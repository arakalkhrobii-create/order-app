import { test, expect } from '@playwright/test';

// Student: 202310877
const STUDENT_ID = '202310877';

test.describe(`Orders API [${STUDENT_ID}]`, () => {
  test('valid request returns 201 with id, status and total', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: { customerId: `C-${STUDENT_ID}`, quantity: 2, unitPrice: 30 },
    });

    expect(response.status()).toBe(201);
    const body = await response.json();
    expect(typeof body.id).toBe('string');
    expect(body.id.length).toBeGreaterThan(0);
    expect(body.status).toBe('PAID');
    expect(body.total).toBe(60);
  });

  test('total follows the discount rule (no discount at exactly 100, 10% above)', async ({ request }) => {
    const noDiscount = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 4, unitPrice: 25 }, // subtotal 100
    });
    expect(noDiscount.status()).toBe(201);
    expect((await noDiscount.json()).total).toBeCloseTo(100, 2);

    const discounted = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 5, unitPrice: 30 }, // subtotal 150
    });
    expect(discounted.status()).toBe(201);
    expect((await discounted.json()).total).toBeCloseTo(135, 2);
  });

  test('empty customer id returns 400', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: { customerId: '', quantity: 1, unitPrice: 10 },
    });

    expect(response.status()).toBe(400);
    expect(await response.text()).toContain('Customer id is required');
  });

  test('quantity of zero returns 400', async ({ request }) => {
    const response = await request.post('/api/orders', {
      data: { customerId: 'C-1', quantity: 0, unitPrice: 10 },
    });

    expect(response.status()).toBe(400);
    expect(await response.text()).toContain('Quantity must be positive');
  });

  test('unknown order id returns 404', async ({ request }) => {
    const response = await request.get('/api/orders/does-not-exist');
    expect(response.status()).toBe(404);
  });

  test('created order can be read back with GET', async ({ request }) => {
    const created = await request.post('/api/orders', {
      data: { customerId: 'C-42', quantity: 3, unitPrice: 20 },
    });
    expect(created.status()).toBe(201);
    const createdBody = await created.json();

    const read = await request.get(`/api/orders/${createdBody.id}`);
    expect(read.status()).toBe(200);
    const readBody = await read.json();
    expect(readBody).toMatchObject({
      id: createdBody.id,
      customerId: 'C-42',
      quantity: 3,
      unitPrice: 20,
      total: 60,
      status: 'PAID',
    });
  });
});
